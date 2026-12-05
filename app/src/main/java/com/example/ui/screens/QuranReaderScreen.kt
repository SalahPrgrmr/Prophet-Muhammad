package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AyahItem
import com.example.data.model.BookmarkItemType
import com.example.data.seed.QuranMetaSeedData
import com.example.ui.components.BasmalahHeader
import com.example.ui.components.ShareCardGenerator
import com.example.ui.components.SurahBenefitsSheet
import com.example.ui.theme.LocalIslamicColors
import com.example.util.ArabicTextFormatter
import com.example.viewmodel.QuranViewMode
import com.example.viewmodel.QuranViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
  viewModel: QuranViewModel,
  surahNumber: Int,
  targetAyah: Int,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val playerState by viewModel.playerState.collectAsStateWithLifecycle()
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
  val surahBenefits by viewModel.surahBenefits.collectAsStateWithLifecycle()
  val extra = LocalIslamicColors.current
  val context = LocalContext.current
  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()

  var showReciterMenu by remember { mutableStateOf(false) }
  var isFocusMode by remember { mutableStateOf(false) }
  var showPlayerBar by remember { mutableStateOf(true) }
  var showPlayerOptions by remember { mutableStateOf(false) }
  var showDownloadSheet by remember { mutableStateOf(false) }
  var showBenefitsSheet by remember { mutableStateOf(false) }

  LaunchedEffect(playerState.isPlaying, playerState.isBuffering) {
    if (playerState.isPlaying || playerState.isBuffering) {
      showPlayerBar = true
    }
  }

  LaunchedEffect(surahNumber, targetAyah) {
    viewModel.loadSurah(surahNumber, targetAyah)
  }

  // Automatically open the next/previous Surah inside the reader when playback advances Surahs
  var lastSyncedPlayerSurah by remember(surahNumber) { mutableIntStateOf(playerState.surahNumber) }
  LaunchedEffect(playerState.surahNumber, playerState.isPlaying, playerState.isBuffering, state.surahNumber) {
    val newPlayerSurah = playerState.surahNumber
    if (newPlayerSurah != lastSyncedPlayerSurah) {
      val shouldOpenNewSurah = lastSyncedPlayerSurah == state.surahNumber &&
        newPlayerSurah != state.surahNumber &&
        (playerState.isPlaying || playerState.isBuffering || playerState.isMiniPlayerVisible)
      lastSyncedPlayerSurah = newPlayerSurah
      if (shouldOpenNewSurah) {
        viewModel.loadSurah(
          surahNumber = newPlayerSurah,
          targetAyah = playerState.currentAyahInSurah.coerceAtLeast(1),
          respectReadingMarker = false,
        )
      }
    } else if (newPlayerSurah == state.surahNumber) {
      lastSyncedPlayerSurah = newPlayerSurah
    }
  }

  // Auto-scroll smoothly & turn Mushaf pages when active recited Ayah changes
  LaunchedEffect(
    playerState.currentAyahInSurah,
    playerState.surahNumber,
    playerState.isPlaying,
    playerState.isBuffering,
    state.ayahs.size,
    state.viewMode,
  ) {
    if (playerState.surahNumber == state.surahNumber &&
      playerState.currentAyahInSurah > 0 &&
      (playerState.isPlaying || playerState.isBuffering)
    ) {
      if (state.viewMode == QuranViewMode.LIST) {
        val idx = state.ayahs.indexOfFirst { it.ayahNumberInSurah == playerState.currentAyahInSurah }
        if (idx >= 0) {
          listState.animateScrollToItem(idx + 1)
        }
      } else {
        val ayahPage = state.ayahs.firstOrNull { it.ayahNumberInSurah == playerState.currentAyahInSurah }?.page
        if (ayahPage != null) {
          val distinctPages = state.ayahs.map { it.page }.distinct().sorted()
          val pageIdx = distinctPages.indexOf(ayahPage)
          if (pageIdx >= 0 && pageIdx != state.selectedPageIndex) {
            viewModel.selectMushafPageIndex(pageIdx)
          }
        }
      }
    } else if (playerState.surahNumber == state.surahNumber && state.viewMode == QuranViewMode.LIST && state.ayahs.isNotEmpty() && playerState.currentAyahInSurah == 0) {
      listState.scrollToItem(0)
    }
  }

  LaunchedEffect(targetAyah, state.ayahs.size) {
    if (targetAyah > 1 && state.ayahs.isNotEmpty() && state.viewMode == QuranViewMode.LIST) {
      val idx = state.ayahs.indexOfFirst { it.ayahNumberInSurah == targetAyah }
      if (idx >= 0) listState.scrollToItem(idx + 1)
    }
  }

  Column(modifier = modifier.fillMaxSize()) {
    // Ultra-Compact Top Reader Bar (with Focus Mode to inspect full Mushaf pages cleanly)
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
      Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier.size(36.dp).testTag("quran_reader_back"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(2.dp))
            Text(
              text = "سورة ${state.surahNameAr}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (!showPlayerBar) {
              IconButton(
                onClick = { showPlayerBar = true },
                modifier = Modifier.size(32.dp).testTag("quran_reopen_player"),
              ) {
                Icon(
                  Icons.Default.Headphones,
                  contentDescription = "إظهار مشغل التلاوة",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            val isPlayingThisSurah = playerState.surahNumber == state.surahNumber && playerState.isPlaying
            IconButton(
              onClick = {
                showPlayerBar = true
                if (playerState.surahNumber == state.surahNumber && (playerState.isPlaying || playerState.currentAyahInSurah > 0)) {
                  viewModel.audioPlayer.togglePlayPause()
                } else {
                  viewModel.playFromAyah(1)
                }
              },
              modifier = Modifier.size(32.dp).testTag("quran_top_play_audio"),
            ) {
              Icon(
                imageVector = if (isPlayingThisSurah) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "تشغيل الصوت",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
            val badgeMeta = state.surahBadgeMeta
            IconButton(
              onClick = {
                showBenefitsSheet = true
                viewModel.openSurahBenefits(state.surahNumber)
              },
              modifier = Modifier.size(36.dp).testTag("quran_surah_benefits_btn"),
            ) {
              BadgedBox(
                badge = {
                  if (badgeMeta.storyCount > 0) {
                    Badge(
                      containerColor = extra.goldAccent,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                      Text(
                        text = ArabicTextFormatter.toArabicDigits(badgeMeta.storyCount),
                        fontSize = 9.sp,
                      )
                    }
                  }
                },
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.MenuBook,
                  contentDescription = "فوائد",
                  tint = if (badgeMeta.isComplete) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                  },
                  modifier = Modifier.size(19.dp),
                )
              }
            }
            IconButton(
              onClick = { viewModel.shareSurahSummary(context) },
              modifier = Modifier.size(32.dp).testTag("quran_share_surah"),
            ) {
              Icon(Icons.Default.Share, contentDescription = "مشاركة السورة", modifier = Modifier.size(18.dp))
            }
            IconButton(
              onClick = { viewModel.toggleMemorizationMode() },
              modifier = Modifier.size(32.dp).testTag("quran_memorization_toggle"),
            ) {
              Icon(
                if (state.memorizationEnabled) Icons.Default.VisibilityOff else Icons.Default.FactCheck,
                contentDescription = "وضع الحفظ",
                tint = if (state.memorizationEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = { showDownloadSheet = true },
              modifier = Modifier.size(32.dp).testTag("quran_download_audio"),
            ) {
              Icon(
                Icons.Default.CloudDownload,
                contentDescription = "تنزيل السورة للاستماع دون اتصال",
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(
              onClick = { isFocusMode = !isFocusMode },
              modifier = Modifier.size(32.dp).testTag("quran_focus_mode_toggle"),
            ) {
              Icon(
                if (isFocusMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                contentDescription = "وضع القراءة الكاملة",
                tint = if (isFocusMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        if (!isFocusMode) {
          // Compact 30dp Mode Pills Row (List, Mushaf Page, Real Mushaf, Marker, Memorization)
          LazyRow(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            items(QuranViewMode.entries) { mode ->
              CompactReaderModePill(
                selected = state.viewMode == mode,
                label = mode.labelAr,
                onClick = { viewModel.setViewMode(mode) },
                modifier = Modifier.testTag("quran_mode_${mode.name}"),
              )
            }
            if (settings.readingMarkerSurah == state.surahNumber) {
              item {
                CompactReaderModePill(
                  selected = true,
                  label = "علامتي: ${ArabicTextFormatter.toArabicDigits(settings.readingMarkerAyah)}",
                  icon = Icons.Default.BookmarkAdded,
                  onClick = {
                    val markedAyah = settings.readingMarkerAyah
                    if (state.viewMode == QuranViewMode.LIST) {
                      val idx = state.ayahs.indexOfFirst { it.ayahNumberInSurah == markedAyah }
                      if (idx >= 0) coroutineScope.launch { listState.animateScrollToItem(idx + 1) }
                    } else {
                      val distinctPages = state.ayahs.map { it.page }.distinct().sorted()
                      val markerPage = state.ayahs.firstOrNull { it.ayahNumberInSurah == markedAyah }?.page
                      val pageIdx = distinctPages.indexOf(markerPage)
                      if (pageIdx >= 0) viewModel.selectMushafPageIndex(pageIdx)
                    }
                  },
                )
              }
            }
            if (state.memorizationEnabled) {
              item {
                CompactReaderModePill(
                  selected = state.hideFirstWordOnlyTest,
                  label = "الكلمة الأولى",
                  onClick = { viewModel.toggleFirstWordTestMode() },
                )
              }
            }
          }
        }

        if (state.downloadProgress != null) {
          LinearProgressIndicator(
            progress = { state.downloadProgress ?: 0f },
            modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
          )
        }
        state.downloadStatusMessage?.let { msg ->
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = msg,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
              maxLines = 2,
            )
            TextButton(onClick = { viewModel.clearDownloadMessage() }) { Text("إغلاق") }
          }
        }
      }
    }

    // Main Content Area
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when {
        state.isLoading -> {
          Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(10.dp))
            Text("جاري تحميل الآيات الكريمة...")
          }
        }

        state.errorMessage != null && state.ayahs.isEmpty() -> {
          Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(state.errorMessage ?: "", textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { viewModel.loadSurah(surahNumber, targetAyah) }) {
              Text("إعادة المحاولة")
            }
          }
        }

        state.viewMode == QuranViewMode.REAL_MUSHAF -> {
          val pages = remember(state.surahNumber, state.ayahs) { state.ayahs.groupBy { it.page }.toSortedMap() }
          val pageNumbers = remember(pages) { pages.keys.toList() }
          if (pageNumbers.isNotEmpty()) {
            key(state.surahNumber) {
              val pagerState = rememberPagerState(
                initialPage = state.selectedPageIndex.coerceIn(0, pageNumbers.lastIndex),
                pageCount = { pageNumbers.size },
              )

              LaunchedEffect(state.selectedPageIndex, pageNumbers.size) {
                val target = state.selectedPageIndex.coerceIn(0, pageNumbers.lastIndex)
                if (pagerState.currentPage != target) {
                  pagerState.animateScrollToPage(target)
                }
              }
              LaunchedEffect(pagerState.currentPage) {
                if (state.selectedPageIndex != pagerState.currentPage) {
                  viewModel.selectMushafPageIndex(pagerState.currentPage)
                }
              }

              val density = LocalDensity.current
              val boundaryThresholdPx = with(density) { 72.dp.toPx() }
              var edgeDragAccumPx by remember(state.surahNumber, pagerState.currentPage) {
                mutableFloatStateOf(0f)
              }
              val boundaryNestedScroll = remember(
                state.surahNumber,
                pagerState,
                pageNumbers.size,
                boundaryThresholdPx,
              ) {
                object : NestedScrollConnection {
                  override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                  ): Offset {
                    if (source == NestedScrollSource.UserInput) {
                      if (pagerState.currentPage == pageNumbers.lastIndex &&
                        available.x > 0f &&
                        state.surahNumber < 114
                      ) {
                        edgeDragAccumPx = (edgeDragAccumPx + available.x).coerceAtLeast(0f)
                        if (edgeDragAccumPx >= boundaryThresholdPx) {
                          edgeDragAccumPx = 0f
                          viewModel.openAdjacentSurah(true)
                        }
                      } else if (pagerState.currentPage == 0 &&
                        available.x < 0f &&
                        state.surahNumber > 1
                      ) {
                        edgeDragAccumPx = (edgeDragAccumPx + available.x).coerceAtMost(0f)
                        if (edgeDragAccumPx <= -boundaryThresholdPx) {
                          edgeDragAccumPx = 0f
                          viewModel.openAdjacentSurah(false)
                        }
                      } else if (consumed.x != 0f) {
                        edgeDragAccumPx = 0f
                      }
                    }
                    return Offset.Zero
                  }

                  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    edgeDragAccumPx = 0f
                    return Velocity.Zero
                  }
                }
              }

              HorizontalPager(
                state = pagerState,
                modifier = Modifier
                  .fillMaxSize()
                  .nestedScroll(boundaryNestedScroll)
                  .testTag("real_mushaf_pager"),
              ) { pageIdx ->
                val currentPageNum = pageNumbers[pageIdx]
                val pageAyahs = pages[currentPageNum].orEmpty()
                RealMushafPageContent(
                  surahNameAr = state.surahNameAr,
                  revelationType = state.revelationType,
                  ayahCount = state.ayahCount,
                  surahNumber = state.surahNumber,
                  pageIndex = pageIdx,
                  totalPages = pageNumbers.size,
                  pageNumber = currentPageNum,
                  pageAyahs = pageAyahs,
                  state = state,
                  playerState = playerState,
                  readingMarkerSurah = settings.readingMarkerSurah,
                  readingMarkerAyah = settings.readingMarkerAyah,
                  fontFamily = settings.fontChoice.fontFamily,
                  fontSizeSp = settings.fontSizeSp,
                  lineHeightMultiplier = settings.lineHeightMultiplier,
                  goldAccent = extra.goldAccent,
                  onTapAyah = { ayah ->
                    if (state.memorizationEnabled) {
                      viewModel.toggleRevealAyah(ayah.ayahNumberInSurah)
                    } else {
                      viewModel.openAyahSheet(ayah)
                    }
                  },
                  onPrevPage = {
                    if (pageIdx > 0) coroutineScope.launch { pagerState.animateScrollToPage(pageIdx - 1) }
                  },
                  onNextPage = {
                    if (pageIdx < pageNumbers.lastIndex) coroutineScope.launch { pagerState.animateScrollToPage(pageIdx + 1) }
                  },
                  onPrevSurah = { viewModel.openAdjacentSurah(false) },
                  onNextSurah = { viewModel.openAdjacentSurah(true) },
                )
              }
            }
          }
        }

        state.viewMode == QuranViewMode.MUSHAF_PAGE -> {
          val pages = state.ayahs.groupBy { it.page }.toSortedMap()
          val pageNumbers = pages.keys.toList()
          val currentPageNum = pageNumbers.getOrNull(state.selectedPageIndex) ?: pageNumbers.firstOrNull() ?: 1
          val pageAyahs = pages[currentPageNum].orEmpty()
          val compactPad = if (settings.compactReadingMode) 10.dp else 16.dp
          val mushafScrollState = rememberScrollState()
          val ayahTopOffsets = remember(state.surahNumber, currentPageNum) { mutableStateMapOf<Int, Int>() }
          val activeRecitingInPage = if (
            playerState.surahNumber == state.surahNumber &&
            (playerState.isPlaying || playerState.isBuffering)
          ) {
            playerState.currentAyahInSurah
          } else {
            -1
          }

          LaunchedEffect(activeRecitingInPage, currentPageNum) {
            if (activeRecitingInPage > 0) {
              val yOffset = ayahTopOffsets[activeRecitingInPage]
              if (yOffset != null) {
                mushafScrollState.animateScrollTo((yOffset - 120).coerceAtLeast(0))
              }
            }
          }

          Column(modifier = Modifier.fillMaxSize().padding(compactPad).verticalScroll(mushafScrollState)) {
            if (pageNumbers.size > 1) {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pageNumbers.size) { idx ->
                  FilterChip(
                    selected = state.selectedPageIndex == idx,
                    onClick = { viewModel.selectMushafPageIndex(idx) },
                    label = { Text("صفحة ${pageNumbers[idx]}") },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
            }
            if (state.selectedPageIndex == 0) {
              BasmalahHeader(
                revelationType = state.revelationType,
                ayahCount = state.ayahCount,
                showBasmalah = state.surahNumber != 9 && state.surahNumber != 1,
                compact = true,
              )
              Spacer(Modifier.height(6.dp))
            }
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(16.dp),
              tonalElevation = 1.dp,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(if (settings.compactReadingMode) 12.dp else 18.dp)) {
                pageAyahs.forEach { ayah ->
                  val isReciting = playerState.surahNumber == state.surahNumber &&
                    playerState.currentAyahInSurah == ayah.ayahNumberInSurah &&
                    (playerState.isPlaying || playerState.isBuffering)
                  val isReadingMarker = settings.readingMarkerSurah == state.surahNumber &&
                    settings.readingMarkerAyah == ayah.ayahNumberInSurah
                  val bg by animateColorAsState(
                    targetValue = when {
                      isReciting -> extra.goldAccent.copy(alpha = 0.26f)
                      isReadingMarker -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                      else -> Color.Transparent
                    },
                    animationSpec = tween(250),
                    label = "mushafHighlight",
                  )
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .onGloballyPositioned { coords ->
                        ayahTopOffsets[ayah.ayahNumberInSurah] = coords.positionInParent().y.toInt()
                      }
                      .clip(RoundedCornerShape(10.dp))
                      .background(bg)
                      .clickable {
                        if (state.memorizationEnabled) {
                          viewModel.toggleRevealAyah(ayah.ayahNumberInSurah)
                        } else {
                          viewModel.openAyahSheet(ayah)
                        }
                      }
                      .padding(vertical = 6.dp, horizontal = 8.dp),
                  ) {
                    if (isReadingMarker || isReciting) {
                      Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        if (isReadingMarker) {
                          Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp),
                          ) {
                            Text(
                              text = "🔖 علامة القراءة الشفافة",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                        }
                        if (isReciting) {
                          Surface(
                            color = extra.goldAccent.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(6.dp),
                          ) {
                            Text(
                              text = "🔊 يتلى الآن",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onSurface,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                        }
                      }
                      Spacer(Modifier.height(4.dp))
                    }
                    Text(
                      text = "${formatAyahForMemorization(ayah, state)} ﴿${ArabicTextFormatter.toArabicDigits(ayah.ayahNumberInSurah)}﴾",
                      style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = settings.fontChoice.fontFamily,
                        fontSize = (settings.fontSizeSp + 2).sp,
                      ),
                      textAlign = TextAlign.Justify,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }
                }
              }
            }
            Spacer(Modifier.height(12.dp))
            SurahFooterNavigationRow(
              surahNumber = state.surahNumber,
              onPrevSurah = { viewModel.openAdjacentSurah(false) },
              onNextSurah = { viewModel.openAdjacentSurah(true) },
            )
          }
        }

        else -> {
          val listGap = if (settings.compactReadingMode) 6.dp else 10.dp
          val cardPad = if (settings.compactReadingMode) 10.dp else 14.dp
          LazyColumn(
            state = listState,
            contentPadding = PaddingValues(if (settings.compactReadingMode) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(listGap),
          ) {
            item {
              BasmalahHeader(
                revelationType = state.revelationType,
                ayahCount = state.ayahCount,
                showBasmalah = state.surahNumber != 9 && state.surahNumber != 1,
                compact = true,
              )
            }
            items(state.ayahs, key = { it.ayahNumberInSurah }) { ayah ->
              val isReciting = playerState.surahNumber == state.surahNumber &&
                playerState.currentAyahInSurah == ayah.ayahNumberInSurah &&
                (playerState.isPlaying || playerState.isBuffering)
              val isReadingMarker = settings.readingMarkerSurah == state.surahNumber &&
                settings.readingMarkerAyah == ayah.ayahNumberInSurah
              val highlightColor by animateColorAsState(
                targetValue = when {
                  isReciting -> extra.goldAccent.copy(alpha = 0.22f)
                  isReadingMarker -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                  else -> MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(durationMillis = 300),
                label = "ayahHighlight",
              )
              val ayahKey = "${ayah.surahNumber}:${ayah.ayahNumberInSurah}"
              val isBookmarked = bookmarks.any {
                it.itemType == BookmarkItemType.AYAH.name && it.itemKey == ayahKey
              }

              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("ayah_card_${ayah.ayahNumberInSurah}")
                  .clickable {
                    if (state.memorizationEnabled) {
                      viewModel.toggleRevealAyah(ayah.ayahNumberInSurah)
                    } else {
                      viewModel.openAyahSheet(ayah)
                    }
                  },
                colors = CardDefaults.cardColors(containerColor = highlightColor),
                border = when {
                  isReciting -> BorderStroke(1.5.dp, extra.goldAccent.copy(alpha = 0.65f))
                  isReadingMarker -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                  else -> null
                },
                shape = RoundedCornerShape(14.dp),
              ) {
                Column(modifier = Modifier.padding(cardPad)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                      ) {
                        Text(
                          text = "آية ${ayah.ayahNumberInSurah}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onPrimaryContainer,
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                      }
                      if (isReciting) {
                        Surface(
                          color = extra.goldAccent.copy(alpha = 0.24f),
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Text(
                            text = "🔊 يتلى الآن",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          )
                        }
                      }
                      if (isReadingMarker) {
                        Surface(
                          color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                          shape = RoundedCornerShape(8.dp),
                        ) {
                          Text(
                            text = "علامة القراءة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                          )
                        }
                      }
                    }
                    Row {
                      if (state.memorizationEnabled) {
                        IconButton(onClick = { viewModel.toggleRevealAyah(ayah.ayahNumberInSurah) }) {
                          val revealed = state.revealedAyahNumbers.contains(ayah.ayahNumberInSurah)
                          Icon(
                            if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "إظهار أو إخفاء الآية",
                          )
                        }
                        TextButton(onClick = {
                          viewModel.saveMemorizationMilestone(ayah.surahNumber, ayah.ayahNumberInSurah)
                          Toast.makeText(context, "تم حفظ التقدم حتى آية ${ayah.ayahNumberInSurah}", Toast.LENGTH_SHORT).show()
                        }) {
                          Text("تم الحفظ")
                        }
                      }
                      IconButton(onClick = {
                        viewModel.setReadingMarker(ayah.surahNumber, ayah.ayahNumberInSurah)
                        Toast.makeText(context, "تم وضع علامة القراءة الشفافة عند آية ${ayah.ayahNumberInSurah}", Toast.LENGTH_SHORT).show()
                      }) {
                        Icon(
                          if (isReadingMarker) Icons.Default.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                          contentDescription = "وضع علامة القراءة الشفافة",
                          tint = if (isReadingMarker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      IconButton(onClick = { viewModel.shareAyahWithTafsir(context, ayah) }) {
                        Icon(
                          Icons.Default.Share,
                          contentDescription = "مشاركة الآية والتفسير",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                      IconButton(onClick = { viewModel.playFromAyah(ayah.ayahNumberInSurah) }) {
                        Icon(
                          Icons.Default.PlayArrow,
                          contentDescription = "تلاوة من هذه الآية",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                      IconButton(onClick = { viewModel.toggleBookmarkAyah(ayah) }) {
                        Icon(
                          if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                          contentDescription = "حفظ الآية",
                          tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                  Spacer(Modifier.height(6.dp))
                  Text(
                    text = formatAyahForMemorization(ayah, state),
                    style = MaterialTheme.typography.bodyLarge.copy(
                      fontFamily = settings.fontChoice.fontFamily,
                      fontSize = (settings.fontSizeSp + 2).sp,
                      lineHeight = ((settings.fontSizeSp + 2) * settings.lineHeightMultiplier).sp,
                    ),
                    textAlign = TextAlign.Start,
                  )
                  if (ayah.hasSajdah) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                      text = "۩ موضع سجدة تلاوة",
                      style = MaterialTheme.typography.labelSmall,
                      color = extra.goldAccent,
                    )
                  }
                }
              }
            }
            item {
              SurahFooterNavigationRow(
                surahNumber = state.surahNumber,
                onPrevSurah = { viewModel.openAdjacentSurah(false) },
                onNextSurah = { viewModel.openAdjacentSurah(true) },
              )
            }
          }
        }
      }
    }

    // Compact Closable Bottom Audio Player Bar
    if (showPlayerBar && !isFocusMode) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp,
        modifier = Modifier.testTag("quran_reader_player_bar"),
      ) {
        var showSpeedMenu by remember { mutableStateOf(false) }
        var showRepeatCountMenu by remember { mutableStateOf(false) }
        var showQualityMenu by remember { mutableStateOf(false) }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
          playerState.errorMessage?.let { err ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f), maxLines = 2)
              TextButton(onClick = { viewModel.audioPlayer.clearError() }) { Text("حسناً") }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Box(modifier = Modifier.weight(1f)) {
              Row(
                modifier = Modifier.clickable { showReciterMenu = true }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  Icons.Default.RecordVoiceOver,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Column {
                  val reciterName = if (playerState.isOfflinePlayback && playerState.surahNumber == state.surahNumber) {
                    playerState.reciterNameAr
                  } else {
                    QuranMetaSeedData.reciters.firstOrNull { it.id == settings.selectedReciterId }?.nameAr
                      ?: playerState.reciterNameAr
                  }
                  Text(reciterName, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  val statusLabel = when {
                    playerState.isBuffering && playerState.currentAyahInSurah > 0 ->
                      "تحميل الآية ${ArabicTextFormatter.toArabicDigits(playerState.currentAyahInSurah)}..."
                    playerState.isBuffering -> "جاري تحميل التلاوة..."
                    playerState.isPlaying && playerState.currentAyahInSurah > 0 ->
                      buildString {
                        append("آية ${ArabicTextFormatter.toArabicDigits(playerState.currentAyahInSurah)}")
                        if (playerState.isOfflinePlayback) append(" • بدون إنترنت")
                      }
                    playerState.isPlaying -> "تلاوة متصلة للسورة"
                    else -> "${QuranMetaSeedData.reciters.size} قارئاً • اضغط للتغيير"
                  }
                  Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              DropdownMenu(expanded = showReciterMenu, onDismissRequest = { showReciterMenu = false }) {
                QuranMetaSeedData.reciters.forEach { reciter ->
                  DropdownMenuItem(
                    text = {
                      Column {
                        Text(reciter.nameAr, fontWeight = FontWeight.SemiBold)
                        Text(reciter.styleAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                    },
                    onClick = {
                      showReciterMenu = false
                      viewModel.selectReciter(reciter.id)
                    },
                  )
                }
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { viewModel.audioPlayer.seekToPreviousAyah() },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(Icons.Default.SkipNext, contentDescription = "الآية السابقة", modifier = Modifier.size(18.dp))
              }
              IconButton(
                onClick = {
                  if (playerState.surahNumber == state.surahNumber && (playerState.isPlaying || playerState.currentAyahInSurah > 0)) {
                    viewModel.audioPlayer.togglePlayPause()
                  } else {
                    viewModel.playFromAyah(1)
                  }
                },
                modifier = Modifier.size(36.dp).testTag("quran_play_pause_button"),
              ) {
                Icon(
                  imageVector = if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = "تشغيل أو إيقاف التلاوة",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
              }
              IconButton(
                onClick = { viewModel.audioPlayer.seekToNextAyah() },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "الآية التالية", modifier = Modifier.size(18.dp))
              }
              IconButton(
                onClick = { showPlayerOptions = !showPlayerOptions },
                modifier = Modifier.size(32.dp).testTag("quran_player_options_toggle"),
              ) {
                Icon(
                  Icons.Default.Tune,
                  contentDescription = "خيارات المشغل",
                  tint = if (showPlayerOptions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
              IconButton(
                onClick = {
                  showPlayerBar = false
                  viewModel.audioPlayer.dismissMiniPlayer()
                },
                modifier = Modifier.size(32.dp).testTag("quran_player_close"),
              ) {
                Icon(
                  Icons.Default.Close,
                  contentDescription = "إغلاق المشغل",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          if (showPlayerOptions) {
            LazyRow(
              modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              if (state.surahNumber > 1) {
                item {
                  CompactReaderModePill(
                    selected = false,
                    label = "السورة السابقة",
                    icon = Icons.Default.FastForward,
                    onClick = { viewModel.playAdjacentSurahFromReader(false) },
                    modifier = Modifier.testTag("quran_prev_surah_btn"),
                  )
                }
              }
              if (state.surahNumber < 114) {
                item {
                  CompactReaderModePill(
                    selected = false,
                    label = "السورة التالية",
                    icon = Icons.Default.FastRewind,
                    onClick = { viewModel.playAdjacentSurahFromReader(true) },
                    modifier = Modifier.testTag("quran_next_surah_btn"),
                  )
                }
              }
              item {
                CompactReaderModePill(
                  selected = settings.repeatSurahEnabled,
                  label = "تكرار السورة",
                  icon = Icons.Default.Repeat,
                  onClick = { viewModel.toggleRepeatSurah() },
                )
              }
              item {
                CompactReaderModePill(
                  selected = settings.autoPlayNextSurah,
                  label = "تلقائي للسورة التالية",
                  icon = Icons.Default.PlaylistPlay,
                  onClick = { viewModel.toggleAutoNextSurah() },
                )
              }
              item {
                Box {
                  CompactReaderModePill(
                    selected = settings.ayahRepeatCount > 1,
                    label = "الآية: ${settings.ayahRepeatCount}×",
                    icon = Icons.Default.RepeatOne,
                    onClick = { showRepeatCountMenu = true },
                  )
                  DropdownMenu(expanded = showRepeatCountMenu, onDismissRequest = { showRepeatCountMenu = false }) {
                    listOf(1, 2, 3, 5, 7).forEach { count ->
                      DropdownMenuItem(
                        text = { Text("تكرار $count ${if (count == 1) "مرة" else "مرات"}") },
                        onClick = {
                          showRepeatCountMenu = false
                          viewModel.setAyahRepeatCount(count)
                        },
                      )
                    }
                  }
                }
              }
              item {
                Box {
                  CompactReaderModePill(
                    selected = settings.playbackSpeed != 1.0f,
                    label = "${settings.playbackSpeed}x",
                    icon = Icons.Default.Speed,
                    onClick = { showSpeedMenu = true },
                  )
                  DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                      DropdownMenuItem(
                        text = { Text("${spd}x") },
                        onClick = {
                          showSpeedMenu = false
                          viewModel.setPlaybackSpeed(spd)
                        },
                      )
                    }
                  }
                }
              }
              item {
                Box {
                  CompactReaderModePill(
                    selected = settings.downloadQualityKbps != 128,
                    label = "${settings.downloadQualityKbps} kbps",
                    icon = Icons.Default.GraphicEq,
                    onClick = { showQualityMenu = true },
                    modifier = Modifier.testTag("quran_player_quality_pill"),
                  )
                  DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                    listOf(
                      64 to "64 kbps — اقتصادي للإنترنت الضعيف",
                      128 to "128 kbps — متوازن (موصى به)",
                      192 to "192 kbps — جودة عالية",
                      320 to "320 kbps — فائقة (للقرّاء الداعمين)",
                    ).forEach { (kbps, title) ->
                      DropdownMenuItem(
                        text = { Text(title) },
                        onClick = {
                          showQualityMenu = false
                          viewModel.setStreamingAudioQuality(kbps)
                        },
                      )
                    }
                  }
                }
              }
              item {
                CompactReaderModePill(
                  selected = false,
                  label = "إيقاف",
                  icon = Icons.Default.Stop,
                  onClick = { viewModel.audioPlayer.stop() },
                )
              }
            }
          }
        }
      }
    }
  }

  // Quality & Reciter Scope Download Bottom Sheet
  if (showDownloadSheet) {
    SurahDownloadOptionsSheet(
      surahNumber = state.surahNumber,
      surahNameAr = state.surahNameAr,
      currentReciterId = settings.selectedReciterId,
      initialQualityKbps = settings.downloadQualityKbps,
      estimateSizeBytes = { count, kbps ->
        viewModel.estimateDownloadSizeBytes(state.surahNumber, count, kbps)
      },
      onDismiss = { showDownloadSheet = false },
      onConfirmDownload = { reciterIds, qualityKbps ->
        showDownloadSheet = false
        viewModel.downloadSurahForReciters(
          surahNumber = state.surahNumber,
          reciterIds = reciterIds,
          qualityKbps = qualityKbps,
        )
      },
    )
  }

  // Surah Benefits Modal Bottom Sheet (الفائدة | القصص والعبر | أسباب النزول والمكان)
  if (showBenefitsSheet) {
    SurahBenefitsSheet(
      data = surahBenefits,
      readingFontFamily = settings.fontChoice.fontFamily,
      fontSizeSp = settings.fontSizeSp,
      lineHeightMultiplier = settings.lineHeightMultiplier,
      onRefreshRemote = { viewModel.refreshSurahBenefits(state.surahNumber, forceRefresh = true) },
      onDismiss = { showBenefitsSheet = false },
    )
  }

  // Multi-Tafsir Across All Schools + Personal Note Bottom Sheet
  val sheetAyah = state.activeTafsirAyah
  if (sheetAyah != null) {
    ModalBottomSheet(onDismissRequest = { viewModel.closeAyahSheet() }) {
      var noteInput by remember(sheetAyah.ayahNumberInSurah) { mutableStateOf(state.activeAyahNote) }
      var showPrimaryTafsirPicker by remember { mutableStateOf(false) }
      var showSecondaryTafsirPicker by remember { mutableStateOf(false) }
      val primaryMeta = QuranMetaSeedData.tafsirs.firstOrNull { it.id == state.primaryTafsirId }
      val secondaryMeta = QuranMetaSeedData.tafsirs.firstOrNull { it.id == state.secondaryTafsirId }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 10.dp),
      ) {
        Text(
          text = "سورة ${state.surahNameAr} — الآية ${sheetAyah.ayahNumberInSurah}",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
          text = sheetAyah.textUthmani,
          style = MaterialTheme.typography.bodyLarge.copy(fontFamily = settings.fontChoice.fontFamily),
        )
        Spacer(Modifier.height(10.dp))

        // Quick Ayah Actions inside Sheet (Recite, Mark Reading Spot, Bookmark)
        val isMarkedHere = settings.readingMarkerSurah == sheetAyah.surahNumber &&
          settings.readingMarkerAyah == sheetAyah.ayahNumberInSurah
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          item {
            FilterChip(
              selected = false,
              onClick = { viewModel.playFromAyah(sheetAyah.ayahNumberInSurah) },
              leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) },
              label = { Text("تلاوة من الآية", style = MaterialTheme.typography.labelSmall) },
            )
          }
          item {
            FilterChip(
              selected = isMarkedHere,
              onClick = {
                viewModel.setReadingMarker(sheetAyah.surahNumber, sheetAyah.ayahNumberInSurah)
                Toast.makeText(context, "تم تثبيت علامة القراءة الشفافة هنا", Toast.LENGTH_SHORT).show()
              },
              leadingIcon = {
                Icon(
                  if (isMarkedHere) Icons.Default.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = {
                Text(
                  if (isMarkedHere) "موضع القراءة الحالي" else "وضع علامة القراءة",
                  style = MaterialTheme.typography.labelSmall,
                )
              },
            )
          }
          item {
            val isSaved = bookmarks.any {
              it.itemType == BookmarkItemType.AYAH.name &&
                it.itemKey == "${sheetAyah.surahNumber}:${sheetAyah.ayahNumberInSurah}"
            }
            FilterChip(
              selected = isSaved,
              onClick = { viewModel.toggleBookmarkAyah(sheetAyah) },
              leadingIcon = {
                Icon(
                  if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(if (isSaved) "محفوظة" else "حفظ", style = MaterialTheme.typography.labelSmall) },
            )
          }
        }
        Spacer(Modifier.height(8.dp))

        // Quick Action: Show ALL 9 Tafsirs & Schools at once!
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = state.showAllSchoolsMode,
            onClick = { viewModel.loadAllTafsirsForActiveAyah() },
            label = { Text("كل التفاسير والمذاهب (${QuranMetaSeedData.tafsirs.size})") },
            modifier = Modifier.weight(1f),
          )
          FilterChip(
            selected = state.compareTafsirEnabled && !state.showAllSchoolsMode,
            onClick = { viewModel.toggleCompareTafsir() },
            leadingIcon = { Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(18.dp)) },
            label = { Text("مقارنة ثنائية") },
          )
        }

        if (!state.showAllSchoolsMode) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(modifier = Modifier.weight(1f)) {
              val primaryName = primaryMeta?.nameAr ?: "التفسير"
              OutlinedButton(onClick = { showPrimaryTafsirPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text(primaryName, maxLines = 1)
              }
              DropdownMenu(expanded = showPrimaryTafsirPicker, onDismissRequest = { showPrimaryTafsirPicker = false }) {
                QuranMetaSeedData.tafsirs.forEach { t ->
                  DropdownMenuItem(
                    text = {
                      Column {
                        Text(t.nameAr, fontWeight = FontWeight.SemiBold)
                        Text("${t.schoolAr} • ${t.authorAr}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                    },
                    onClick = {
                      showPrimaryTafsirPicker = false
                      viewModel.selectPrimaryTafsir(t.id)
                    },
                  )
                }
              }
            }
          }

          if (state.compareTafsirEnabled) {
            Box(modifier = Modifier.padding(top = 6.dp)) {
              val secName = secondaryMeta?.nameAr ?: "التفسير الثاني"
              OutlinedButton(onClick = { showSecondaryTafsirPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text("التفسير الثاني: $secName")
              }
              DropdownMenu(expanded = showSecondaryTafsirPicker, onDismissRequest = { showSecondaryTafsirPicker = false }) {
                QuranMetaSeedData.tafsirs.forEach { t ->
                  DropdownMenuItem(
                    text = { Text("${t.nameAr} (${t.schoolAr})") },
                    onClick = {
                      showSecondaryTafsirPicker = false
                      viewModel.selectSecondaryTafsir(t.id)
                    },
                  )
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))
        if (state.isTafsirLoading) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("جاري جلب التفسير من المصادر المعتمدة...")
          }
        } else if (state.tafsirError != null) {
          Text(state.tafsirError ?: "", color = MaterialTheme.colorScheme.error)
        } else if (state.showAllSchoolsMode) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            QuranMetaSeedData.tafsirs.forEach { edition ->
              val tafsirBody = state.allTafsirsMap[edition.id] ?: "غير متاح لهذه الآية"
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Text(edition.nameAr, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                  Text("${edition.schoolAr} — ${edition.authorAr}", style = MaterialTheme.typography.labelSmall, color = extra.goldAccent)
                  Text(
                    text = ArabicTextFormatter.applyDiacriticsOption(edition.methodologySummaryAr, settings.showDiacriticsInExplanations),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(8.dp))
                  FormattedTafsirBody(
                    rawText = tafsirBody,
                    showDiacritics = settings.showDiacriticsInExplanations,
                  )
                }
              }
            }
          }
        } else {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              if (primaryMeta != null) {
                Text("${primaryMeta.nameAr} — ${primaryMeta.schoolAr}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                  text = ArabicTextFormatter.applyDiacriticsOption(primaryMeta.methodologySummaryAr, settings.showDiacriticsInExplanations),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
              }
              FormattedTafsirBody(
                rawText = state.primaryTafsirText ?: "اختر التفاسير لعرضها.",
                showDiacritics = settings.showDiacriticsInExplanations,
              )
            }
          }
          if (state.compareTafsirEnabled && state.secondaryTafsirText != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                if (secondaryMeta != null) {
                  Text("${secondaryMeta.nameAr} — ${secondaryMeta.schoolAr}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.height(6.dp))
                }
                FormattedTafsirBody(
                  rawText = state.secondaryTafsirText ?: "",
                  showDiacritics = settings.showDiacriticsInExplanations,
                )
              }
            }
          }
        }

        Spacer(Modifier.height(14.dp))
        // Personal Note Editor
        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          label = { Text("ملاحظة شخصية على الآية") },
          modifier = Modifier.fillMaxWidth(),
          minLines = 2,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = {
              viewModel.saveAyahNote(sheetAyah, noteInput)
              Toast.makeText(context, "تم حفظ الملاحظة", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.weight(1f),
          ) {
            Text("حفظ الملاحظة")
          }
          OutlinedButton(
            onClick = {
              val activeExplanation = state.primaryTafsirText
                ?.takeUnless { it.contains("غير متوفر") }
                ?.let { "${primaryMeta?.nameAr ?: "التفسير"}: $it" }
              ShareCardGenerator.shareRichCard(
                context = context,
                title = "سورة ${state.surahNameAr} — الآية ${sheetAyah.ayahNumberInSurah}",
                body = "﴿${sheetAyah.textUthmani}﴾",
                tafsirOrExplanation = activeExplanation,
                reference = "القرآن الكريم (${state.surahNameAr}: ${sheetAyah.ayahNumberInSurah})",
              )
            },
          ) {
            Icon(Icons.Default.Share, contentDescription = "مشاركة الآية والتفسير")
            Spacer(Modifier.width(4.dp))
            Text("مشاركة")
          }
        }
        Spacer(Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun SurahFooterNavigationRow(
  surahNumber: Int,
  onPrevSurah: () -> Unit,
  onNextSurah: () -> Unit,
) {
  val prevName = QuranMetaSeedData.surahs.getOrNull(surahNumber - 2)?.nameAr
  val nextName = QuranMetaSeedData.surahs.getOrNull(surahNumber)?.nameAr
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (prevName != null) {
      OutlinedButton(
        onClick = onPrevSurah,
        modifier = Modifier.weight(1f),
      ) {
        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("سورة $prevName", maxLines = 1)
      }
    }
    if (nextName != null) {
      Button(
        onClick = onNextSurah,
        modifier = Modifier.weight(1f),
      ) {
        Text("التالية: $nextName", maxLines = 1)
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
      }
    }
  }
}

private data class FittedPageTextStyle(
  val fontSizeSp: Float,
  val lineHeightSp: Float,
  val overflowsAtMin: Boolean,
)

@Composable
internal fun RealMushafPageContent(
  surahNameAr: String,
  revelationType: String,
  ayahCount: Int,
  surahNumber: Int,
  pageIndex: Int,
  totalPages: Int,
  pageNumber: Int,
  pageAyahs: List<AyahItem>,
  state: com.example.viewmodel.QuranReaderUiState,
  playerState: com.example.service.QuranPlayerState,
  readingMarkerSurah: Int,
  readingMarkerAyah: Int,
  fontFamily: FontFamily,
  fontSizeSp: Int,
  lineHeightMultiplier: Float,
  goldAccent: Color,
  onTapAyah: (AyahItem) -> Unit,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
  onPrevSurah: () -> Unit,
  onNextSurah: () -> Unit,
) {
  val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.35f
  val parchmentColor = when {
    isDark && MaterialTheme.colorScheme.surface.luminance() > 0.022f -> Color(0xFF252D37)
    isDark -> Color(0xFF141E29)
    else -> Color(0xFFFCF6E5)
  }
  val borderPrimary = MaterialTheme.colorScheme.primary
  val markerHighlight = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
  val recitingHighlight = goldAccent.copy(alpha = 0.28f)
  val juzNumber = pageAyahs.firstOrNull()?.juz ?: 1
  val markerOnThisPage = if (readingMarkerSurah == surahNumber) {
    pageAyahs.firstOrNull { it.ayahNumberInSurah == readingMarkerAyah }
  } else null

  val activeAyahNum = if (
    playerState.surahNumber == surahNumber &&
    (playerState.isPlaying || playerState.isBuffering)
  ) {
    playerState.currentAyahInSurah
  } else {
    -1
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 8.dp, vertical = 4.dp),
  ) {
    Surface(
      color = parchmentColor,
      shape = RoundedCornerShape(16.dp),
      shadowElevation = 3.dp,
      modifier = Modifier
        .fillMaxSize()
        .testTag("real_mushaf_page_$pageNumber"),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .drawBehind {
            val outerStroke = Stroke(width = 2.dp.toPx())
            val innerStroke = Stroke(width = 1.dp.toPx())
            val padOuter = 5.dp.toPx()
            val padInner = 9.dp.toPx()
            drawRoundRect(
              color = goldAccent.copy(alpha = 0.72f),
              topLeft = Offset(padOuter, padOuter),
              size = Size(size.width - padOuter * 2, size.height - padOuter * 2),
              cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
              style = outerStroke,
            )
            drawRoundRect(
              color = borderPrimary.copy(alpha = 0.45f),
              topLeft = Offset(padInner, padInner),
              size = Size(size.width - padInner * 2, size.height - padInner * 2),
              cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
              style = innerStroke,
            )
          }
          .padding(horizontal = 15.dp, vertical = 12.dp),
      ) {
        Column(modifier = Modifier.fillMaxSize()) {
          // Authentic Top Mushaf Header Bar: Juz | Live Sync / Reading Marker Badge | Surah
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = goldAccent.copy(alpha = 0.16f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "الجزء ${ArabicTextFormatter.toArabicDigits(juzNumber)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }

            if (activeAyahNum > 0 && pageAyahs.any { it.ayahNumberInSurah == activeAyahNum }) {
              Surface(
                color = goldAccent.copy(alpha = 0.24f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "يتلى: آية ${ArabicTextFormatter.toArabicDigits(activeAyahNum)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            } else if (markerOnThisPage != null) {
              Surface(
                color = borderPrimary.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
              ) {
                Text(
                  text = "موضع القراءة: آية ${ArabicTextFormatter.toArabicDigits(markerOnThisPage.ayahNumberInSurah)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = borderPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            Surface(
              color = borderPrimary.copy(alpha = 0.12f),
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "سورة $surahNameAr",
                style = MaterialTheme.typography.labelMedium,
                color = borderPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }

          Spacer(Modifier.height(4.dp))
          HorizontalDivider(color = goldAccent.copy(alpha = 0.45f))
          Spacer(Modifier.height(4.dp))

          if (pageIndex == 0) {
            BasmalahHeader(
              revelationType = revelationType,
              ayahCount = ayahCount,
              showBasmalah = surahNumber != 9 && surahNumber != 1,
              compact = true,
            )
            Spacer(Modifier.height(4.dp))
          }

          // Continuous Flowing Inline Quranic Text with Viewport Auto-Fit & Interactive Tap-Per-Ayah
          val activeSheetAyahNum = state.activeTafsirAyah?.takeIf { it.surahNumber == surahNumber }?.ayahNumberInSurah ?: -1

          val annotatedPage = remember(
            pageAyahs,
            activeAyahNum,
            activeSheetAyahNum,
            readingMarkerSurah,
            readingMarkerAyah,
            state.memorizationEnabled,
            state.revealedAyahNumbers,
            state.hideFirstWordOnlyTest,
            borderPrimary,
            goldAccent,
          ) {
            buildAnnotatedString {
              pageAyahs.forEachIndexed { idx, ayah ->
                val isReciting = ayah.ayahNumberInSurah == activeAyahNum
                val isMarked = readingMarkerSurah == surahNumber && readingMarkerAyah == ayah.ayahNumberInSurah
                val isSheetSelected = ayah.ayahNumberInSurah == activeSheetAyahNum
                val bgColor = when {
                  isReciting -> recitingHighlight
                  isMarked -> markerHighlight
                  isSheetSelected -> goldAccent.copy(alpha = 0.14f)
                  else -> Color.Transparent
                }
                pushStringAnnotation(tag = "AYAH", annotation = ayah.ayahNumberInSurah.toString())
                withStyle(SpanStyle(background = bgColor)) {
                  append(formatAyahForMemorization(ayah, state))
                  append(" ")
                  withStyle(
                    SpanStyle(
                      color = goldAccent,
                      fontWeight = FontWeight.Bold,
                    ),
                  ) {
                    append("﴿${ArabicTextFormatter.toArabicDigits(ayah.ayahNumberInSurah)}﴾")
                  }
                  if (ayah.hasSajdah) {
                    withStyle(SpanStyle(color = borderPrimary, fontWeight = FontWeight.Bold)) {
                      append(" ۩")
                    }
                  }
                }
                pop()
                if (idx < pageAyahs.lastIndex) {
                  append(" ")
                }
              }
            }
          }

          val textMeasurer = rememberTextMeasurer()
          val baseBodyStyle = MaterialTheme.typography.bodyLarge

          BoxWithConstraints(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            val maxW = constraints.maxWidth
            val maxH = constraints.maxHeight
            val preferredMaxSp = (fontSizeSp + 6).coerceIn(16, 30).toFloat()
            val preferredLineRatio = lineHeightMultiplier.coerceIn(1.36f, 1.58f)

            val fittedStyle = remember(
              annotatedPage,
              maxW,
              maxH,
              fontFamily,
              preferredMaxSp,
              preferredLineRatio,
            ) {
              if (maxW <= 0 || maxH <= 0 || annotatedPage.isEmpty()) {
                FittedPageTextStyle(
                  fontSizeSp = preferredMaxSp.coerceAtMost(22f),
                  lineHeightSp = preferredMaxSp.coerceAtMost(22f) * preferredLineRatio,
                  overflowsAtMin = false,
                )
              } else {
                val minSp = 9.5f
                val maxSp = preferredMaxSp.coerceAtLeast(minSp)
                fun lineHeightFor(sp: Float): Float {
                  val t = ((sp - minSp) / (maxSp - minSp).coerceAtLeast(1f)).coerceIn(0f, 1f)
                  val ratio = 1.24f + t * (preferredLineRatio - 1.24f)
                  return sp * ratio
                }

                fun fits(sp: Float): Boolean {
                  val lh = lineHeightFor(sp)
                  val result = textMeasurer.measure(
                    text = annotatedPage,
                    style = baseBodyStyle.merge(
                      TextStyle(
                        fontFamily = fontFamily,
                        fontSize = sp.sp,
                        lineHeight = lh.sp,
                        textAlign = TextAlign.Justify,
                      ),
                    ),
                    constraints = Constraints(maxWidth = maxW),
                  )
                  return result.size.height <= maxH
                }

                if (!fits(minSp)) {
                  FittedPageTextStyle(
                    fontSizeSp = minSp,
                    lineHeightSp = lineHeightFor(minSp),
                    overflowsAtMin = true,
                  )
                } else {
                  var low = minSp
                  var high = maxSp
                  var best = minSp
                  repeat(14) {
                    val mid = (low + high) / 2f
                    if (fits(mid)) {
                      best = mid
                      low = mid
                    } else {
                      high = mid
                    }
                  }
                  FittedPageTextStyle(
                    fontSizeSp = best,
                    lineHeightSp = lineHeightFor(best),
                    overflowsAtMin = false,
                  )
                }
              }
            }

            var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
            val overflowScrollState = rememberScrollState()
            val textContainerModifier = if (fittedStyle.overflowsAtMin) {
              Modifier
                .fillMaxSize()
                .verticalScroll(overflowScrollState)
            } else {
              Modifier.fillMaxWidth()
            }

            Box(
              modifier = textContainerModifier,
              contentAlignment = if (fittedStyle.overflowsAtMin) Alignment.TopCenter else Alignment.Center,
            ) {
              Text(
                text = annotatedPage,
                style = baseBodyStyle.copy(
                  fontFamily = fontFamily,
                  fontSize = fittedStyle.fontSizeSp.sp,
                  lineHeight = fittedStyle.lineHeightSp.sp,
                ),
                textAlign = TextAlign.Justify,
                onTextLayout = { textLayoutResult = it },
                modifier = Modifier
                  .fillMaxWidth()
                  .pointerInput(pageAyahs, annotatedPage) {
                    detectTapGestures { offset ->
                      val layout = textLayoutResult ?: return@detectTapGestures
                      val charOffset = layout.getOffsetForPosition(offset)
                      val tappedAyahNum = annotatedPage
                        .getStringAnnotations(tag = "AYAH", start = charOffset, end = charOffset)
                        .firstOrNull()
                        ?.item
                        ?.toIntOrNull()
                      if (tappedAyahNum != null) {
                        pageAyahs.firstOrNull { it.ayahNumberInSurah == tappedAyahNum }?.let(onTapAyah)
                      }
                    }
                  },
              )
            }
          }

          Spacer(Modifier.height(4.dp))
          HorizontalDivider(color = goldAccent.copy(alpha = 0.45f))
          Spacer(Modifier.height(4.dp))

          // Bottom Mushaf Page Number & Turn Controls (transitions to adjacent Surahs on boundary pages)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { if (pageIndex > 0) onPrevPage() else onPrevSurah() },
              enabled = pageIndex > 0 || surahNumber > 1,
              modifier = Modifier.testTag("mushaf_prev_btn"),
            ) {
              Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "الصفحة أو السورة السابقة")
              Text(
                text = if (pageIndex > 0) "السابقة" else "السورة السابقة",
                style = MaterialTheme.typography.labelMedium,
              )
            }

            Surface(
              color = goldAccent.copy(alpha = 0.16f),
              shape = RoundedCornerShape(20.dp),
            ) {
              Text(
                text = "﴿ ${ArabicTextFormatter.toArabicDigits(pageNumber)} ﴾",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
              )
            }

            TextButton(
              onClick = { if (pageIndex < totalPages - 1) onNextPage() else onNextSurah() },
              enabled = pageIndex < totalPages - 1 || surahNumber < 114,
              modifier = Modifier.testTag("mushaf_next_btn"),
            ) {
              Text(
                text = if (pageIndex < totalPages - 1) "التالية" else "السورة التالية",
                style = MaterialTheme.typography.labelMedium,
              )
              Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "الصفحة أو السورة التالية")
            }
          }
        }
      }
    }
  }
}

private fun formatAyahForMemorization(ayah: AyahItem, state: com.example.viewmodel.QuranReaderUiState): String {
  if (!state.memorizationEnabled || state.revealedAyahNumbers.contains(ayah.ayahNumberInSurah)) {
    return ayah.textUthmani
  }
  val words = ayah.textUthmani.split(" ")
  return if (state.hideFirstWordOnlyTest && words.isNotEmpty()) {
    "${words.first()} " + words.drop(1).joinToString(" ") { "••••" }
  } else {
    "•••• •••• •••• (اضغط لإظهار الآية ${ayah.ayahNumberInSurah})"
  }
}

@Composable
private fun FormattedTafsirBody(
  rawText: String,
  showDiacritics: Boolean,
) {
  val sections = remember(rawText, showDiacritics) {
    ArabicTextFormatter.formatTafsirSections(rawText, showDiacritics)
  }
  val primaryColor = MaterialTheme.colorScheme.primary
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    sections.forEach { section ->
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!section.heading.isNullOrBlank()) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(primaryColor),
            )
            Text(
              text = ArabicTextFormatter.applyDiacriticsOption(section.heading, showDiacritics),
              style = MaterialTheme.typography.titleSmall,
              color = primaryColor,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        section.paragraphs.forEach { para ->
          val styled = remember(para, primaryColor) {
            buildAnnotatedString {
              val quoteRegex = Regex("(\\{[^}]+\\}|﴿[^﴾]+﴾|«[^»]+»)")
              var lastIndex = 0
              for (match in quoteRegex.findAll(para)) {
                if (match.range.first > lastIndex) {
                  append(para.substring(lastIndex, match.range.first))
                }
                withStyle(SpanStyle(color = primaryColor, fontWeight = FontWeight.SemiBold)) {
                  append(match.value)
                }
                lastIndex = match.range.last + 1
              }
              if (lastIndex < para.length) {
                append(para.substring(lastIndex))
              }
            }
          }
          Text(
            text = styled,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 26.sp),
            textAlign = TextAlign.Start,
          )
        }
      }
    }
  }
}

@Composable
private fun CompactReaderModePill(
  selected: Boolean,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: ImageVector? = null,
) {
  Surface(
    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
    shape = RoundedCornerShape(14.dp),
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      if (icon != null) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(13.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SurahDownloadOptionsSheet(
  surahNumber: Int,
  surahNameAr: String,
  currentReciterId: String,
  initialQualityKbps: Int,
  estimateSizeBytes: suspend (reciterCount: Int, qualityKbps: Int) -> Long,
  onDismiss: () -> Unit,
  onConfirmDownload: (reciterIds: List<String>, qualityKbps: Int) -> Unit,
) {
  var scopeMode by remember { mutableIntStateOf(0) } // 0 = current, 1 = pick specific, 2 = all 24
  var chosenReciterId by remember { mutableStateOf(currentReciterId) }
  var showReciterDropdown by remember { mutableStateOf(false) }
  var selectedQuality by remember { mutableIntStateOf(initialQualityKbps) }
  var estimatedBytes by remember { mutableStateOf(0L) }

  val targetReciterIds = remember(scopeMode, chosenReciterId, currentReciterId) {
    when (scopeMode) {
      0 -> listOf(currentReciterId)
      1 -> listOf(chosenReciterId)
      else -> QuranMetaSeedData.reciters.map { it.id }
    }
  }

  LaunchedEffect(surahNumber, targetReciterIds.size, selectedQuality) {
    estimatedBytes = estimateSizeBytes(targetReciterIds.size, selectedQuality)
  }

  val estMb = estimatedBytes / (1024.0 * 1024.0)
  val estSizeFormatted = if (estMb >= 1.0) String.format("%.2f ميجابايت", estMb) else String.format("%.0f كيلوبايت", estimatedBytes / 1024.0)

  val folderPreview = when (scopeMode) {
    0 -> "Prophet-Mohammed/${currentReciterId}/${selectedQuality}kbps"
    1 -> "Prophet-Mohammed/${chosenReciterId}/${selectedQuality}kbps"
    else -> "Prophet-Mohammed/<كل قارئ>/${selectedQuality}kbps"
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "تنزيل سورة $surahNameAr للاستماع دون إنترنت",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
      )

      Text("نطاق القراء للتنزيل:", style = MaterialTheme.typography.labelLarge)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = scopeMode == 0,
          onClick = { scopeMode = 0 },
          label = { Text("القارئ الحالي", style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = scopeMode == 1,
          onClick = { scopeMode = 1 },
          label = { Text("تحديد قارئ", style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.weight(1f),
        )
        FilterChip(
          selected = scopeMode == 2,
          onClick = { scopeMode = 2 },
          label = { Text("جميع القراء (${QuranMetaSeedData.reciters.size})", style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.weight(1f),
        )
      }

      if (scopeMode == 1) {
        Box {
          val pickedName = QuranMetaSeedData.reciters.firstOrNull { it.id == chosenReciterId }?.nameAr ?: chosenReciterId
          OutlinedButton(onClick = { showReciterDropdown = true }, modifier = Modifier.fillMaxWidth()) {
            Text("القارئ المختار: $pickedName")
          }
          DropdownMenu(expanded = showReciterDropdown, onDismissRequest = { showReciterDropdown = false }) {
            QuranMetaSeedData.reciters.forEach { reciter ->
              DropdownMenuItem(
                text = { Text("${reciter.nameAr} (${reciter.styleAr})") },
                onClick = {
                  chosenReciterId = reciter.id
                  showReciterDropdown = false
                },
              )
            }
          }
        }
      }

      Text("جودة الصوت وحجم التنزيل:", style = MaterialTheme.typography.labelLarge)
      val qualities = listOf(
        64 to "64 kbps\nاقتصادي",
        128 to "128 kbps\nموصى به",
        192 to "192 kbps\nعالية",
        320 to "320 kbps\nفائقة",
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        qualities.forEach { (kbps, label) ->
          val isSel = selectedQuality == kbps
          Surface(
            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            border = if (isSel) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(10.dp))
              .clickable { selectedQuality = kbps }
              .testTag("download_quality_$kbps"),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              textAlign = TextAlign.Center,
              fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
              color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            )
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "الحجم التقديري: $estSizeFormatted (${targetReciterIds.size} ${if (targetReciterIds.size == 1) "قارئ" else "قرّاء"})",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "مجلد الحفظ المنظّم: $folderPreview",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text("إلغاء")
        }
        Button(
          onClick = { onConfirmDownload(targetReciterIds, selectedQuality) },
          modifier = Modifier.weight(1f).testTag("confirm_download_surah_btn"),
        ) {
          Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("بدء التنزيل")
        }
      }
      Spacer(Modifier.height(14.dp))
    }
  }
}
