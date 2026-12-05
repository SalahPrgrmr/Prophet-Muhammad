package com.example.service

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.data.model.AyahItem
import com.example.data.repository.AyahTimingSegment
import com.example.data.repository.QuranRepository
import com.example.data.seed.QuranMetaSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuranPlayerState(
  val surahNumber: Int = 1,
  val surahNameAr: String = "الفَاتِحَة",
  val currentAyahInSurah: Int = 0,
  val isFullSurahMode: Boolean = false,
  val isOfflinePlayback: Boolean = false,
  val reciterId: String = "ar.alafasy",
  val reciterNameAr: String = "مشاري راشد العفاسي",
  val isPlaying: Boolean = false,
  val isBuffering: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val repeatSurahEnabled: Boolean = false,
  val autoPlayNextSurah: Boolean = true,
  val ayahRepeatCount: Int = 1,
  val currentAyahRepeatIteration: Int = 1,
  val playbackSpeed: Float = 1.0f,
  val qualityKbps: Int = 128,
  val isMiniPlayerVisible: Boolean = false,
  val errorMessage: String? = null,
)

@OptIn(UnstableApi::class)
class QuranAudioPlayer(
  private val context: Context,
  private val quranRepository: QuranRepository,
) {
  private val _state = MutableStateFlow(QuranPlayerState())
  val state: StateFlow<QuranPlayerState> = _state.asStateFlow()

  private val scope = CoroutineScope(Dispatchers.Main)
  private var progressJob: Job? = null
  private var fullSurahLoadJob: Job? = null
  private var activePlaybackSessionId: Long = 0L

  private var currentAyahList: List<AyahItem> = emptyList()
  private var expandedPlaylistEntries: List<Pair<AyahItem, Int>> = emptyList()
  private var usingFallbackSource: Boolean = false

  private var offlinePreferredReciterId: String = ""
  private var preferredQualityKbps: Int = 128

  private data class PlaybackResumeAnchor(
    val surahNumber: Int,
    val ayahList: List<AyahItem>,
    val ayahNumberInSurah: Int,
    val repeatIteration: Int,
    val inAyahOffsetMs: Long,
    val surahPositionMs: Long,
    val reciterId: String,
    val autoPlay: Boolean,
  )

  private var activeSurahTimings: List<AyahTimingSegment> = emptyList()
  private var activeTimingsAreExact: Boolean = false
  private var pendingFullSurahSeekAyah: Int = 0
  private var pendingInAyahSeekMs: Long = 0L
  private var pendingFullSurahSeekMs: Long = -1L
  private var pendingAutoPlayAfterSeek: Boolean = true
  private var lastExactRepeatAyah: Int = -1
  private var exactRepeatIteration: Int = 1

  var onBeforeStartPlayback: (() -> Unit)? = null

  private val httpDataSourceFactory = DefaultHttpDataSource.Factory()
    .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
    .setAllowCrossProtocolRedirects(true)
    .setConnectTimeoutMs(15_000)
    .setReadTimeoutMs(15_000)

  private val dataSourceFactory = DefaultDataSource.Factory(context.applicationContext, httpDataSourceFactory)

  private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
    .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
    .setAudioAttributes(
      AudioAttributes.Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .setUsage(C.USAGE_MEDIA)
        .build(),
      true,
    )
    .setHandleAudioBecomingNoisy(true)
    .build()

  val exoPlayer: ExoPlayer
    get() = player

  init {
    player.addListener(object : Player.Listener {
      override fun onIsPlayingChanged(isPlaying: Boolean) {
        _state.update { it.copy(isPlaying = isPlaying) }
        updatePollingState()
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        val buffering = playbackState == Player.STATE_BUFFERING
        _state.update { it.copy(isBuffering = buffering) }
        if (playbackState == Player.STATE_READY) {
          syncPlaybackState()
          if (!_state.value.isFullSurahMode || pendingFullSurahSeekAyah == 0) {
            pendingInAyahSeekMs = 0L
            pendingFullSurahSeekMs = -1L
          }
        }
        if (playbackState == Player.STATE_ENDED) {
          stopProgressPolling()
          handlePlaybackEnded()
        } else {
          updatePollingState()
        }
      }

      override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        syncPerAyahFromPlayerIndex()
      }

      override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
      ) {
        syncPlaybackState()
      }

      override fun onPlayerError(error: PlaybackException) {
        val current = _state.value
        if (!usingFallbackSource && currentAyahList.isNotEmpty() && !current.isOfflinePlayback) {
          val startAyah = current.currentAyahInSurah.takeIf { it > 0 }
            ?: pendingFullSurahSeekAyah.takeIf { it > 0 }
            ?: currentAyahList.first().ayahNumberInSurah
          val resumeMs = if (pendingInAyahSeekMs > 0L) pendingInAyahSeekMs else player.currentPosition.coerceAtLeast(0L)
          val switched = tryPlayWithFallback(
            surahNumber = current.surahNumber,
            ayahList = currentAyahList,
            startAyahInSurah = startAyah,
            reciterId = current.reciterId,
            initialOffsetInAyahMs = resumeMs,
            autoPlay = pendingAutoPlayAfterSeek || current.isPlaying || current.isBuffering,
          )
          if (switched) return
        }
        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            errorMessage = if (current.isOfflinePlayback) {
              "تعذر تشغيل الملف المحلّي. تأكد من تنزيل السورة بالكامل."
            } else {
              "تعذر تشغيل التلاوة. يرجى التحقق من الاتصال بالإنترنت أو تنزيل السورة."
            },
          )
        }
        stopProgressPolling()
      }
    })
  }

  private fun updatePollingState() {
    val st = _state.value
    if (st.isPlaying || st.isBuffering) {
      startProgressPolling()
    } else {
      stopProgressPolling()
    }
  }

  private fun syncPerAyahFromPlayerIndex() {
    val current = _state.value
    if (current.isFullSurahMode) return
    val idx = player.currentMediaItemIndex
    val entry = expandedPlaylistEntries.getOrNull(idx) ?: return
    val ayahNum = entry.first.ayahNumberInSurah
    val iter = entry.second
    if (current.currentAyahInSurah != ayahNum || current.currentAyahRepeatIteration != iter || current.errorMessage != null) {
      _state.update {
        it.copy(
          currentAyahInSurah = ayahNum,
          currentAyahRepeatIteration = iter,
          errorMessage = null,
        )
      }
    }
  }

  private fun syncPlaybackState() {
    val current = _state.value
    val posMs = player.currentPosition.coerceAtLeast(0L)
    val durMs = player.duration.coerceAtLeast(0L)

    if (!current.isFullSurahMode) {
      syncPerAyahFromPlayerIndex()
      _state.update { it.copy(positionMs = posMs, durationMs = durMs) }
      return
    }

    if (currentAyahList.isEmpty()) {
      _state.update { it.copy(positionMs = posMs, durationMs = durMs) }
      return
    }

    if (activeSurahTimings.isEmpty() && durMs > 0L) {
      activeSurahTimings = quranRepository.estimateAyahTimings(current.surahNumber, currentAyahList, durMs)
      activeTimingsAreExact = false
    }

    if (pendingFullSurahSeekAyah > 0 && activeSurahTimings.isNotEmpty() && durMs > 0L) {
      val targetSeg = activeSurahTimings.firstOrNull { it.ayahNumber == pendingFullSurahSeekAyah }
      val savedOffsetMs = pendingInAyahSeekMs
      val savedAutoPlay = pendingAutoPlayAfterSeek
      pendingFullSurahSeekAyah = 0
      pendingInAyahSeekMs = 0L
      pendingFullSurahSeekMs = -1L
      if (targetSeg != null) {
        val maxOffset = (targetSeg.endMs - targetSeg.startMs - 250L).coerceAtLeast(0L)
        val clampedOffset = savedOffsetMs.coerceIn(0L, maxOffset)
        val targetMs = targetSeg.startMs + clampedOffset
        lastExactRepeatAyah = targetSeg.ayahNumber
        exactRepeatIteration = 1
        player.seekTo(targetMs)
        if (savedAutoPlay) {
          player.playWhenReady = true
          player.play()
        }
        _state.update {
          it.copy(
            currentAyahInSurah = targetSeg.ayahNumber,
            currentAyahRepeatIteration = 1,
            positionMs = targetMs,
            durationMs = durMs,
          )
        }
        return
      } else if (savedAutoPlay) {
        player.playWhenReady = true
        player.play()
      }
    }

    // Do not let 0ms buffering ticks overwrite currentAyahInSurah while a seek is still pending
    if (pendingFullSurahSeekAyah > 0) {
      _state.update { it.copy(durationMs = durMs) }
      return
    }

    val timings = activeSurahTimings
    if (timings.isNotEmpty()) {
      if (activeTimingsAreExact && current.ayahRepeatCount > 1 && lastExactRepeatAyah > 0) {
        val currentSeg = timings.firstOrNull { it.ayahNumber == lastExactRepeatAyah }
        if (currentSeg != null && posMs >= currentSeg.endMs - 80L && exactRepeatIteration < current.ayahRepeatCount) {
          exactRepeatIteration++
          player.seekTo(currentSeg.startMs)
          _state.update {
            it.copy(
              currentAyahInSurah = currentSeg.ayahNumber,
              currentAyahRepeatIteration = exactRepeatIteration,
              positionMs = currentSeg.startMs,
              durationMs = durMs,
            )
          }
          return
        }
      }

      val matchedSeg = timings.lastOrNull { posMs >= it.startMs } ?: timings.first()
      if (matchedSeg.ayahNumber != lastExactRepeatAyah) {
        lastExactRepeatAyah = matchedSeg.ayahNumber
        exactRepeatIteration = 1
      }
      _state.update {
        it.copy(
          positionMs = posMs,
          durationMs = durMs,
          currentAyahInSurah = matchedSeg.ayahNumber,
          currentAyahRepeatIteration = exactRepeatIteration,
        )
      }
    } else {
      _state.update { it.copy(positionMs = posMs, durationMs = durMs) }
    }
  }

  private fun handlePlaybackEnded() {
    val current = _state.value
    if (current.repeatSurahEnabled && currentAyahList.isNotEmpty()) {
      if (player.mediaItemCount > 0) {
        lastExactRepeatAyah = -1
        exactRepeatIteration = 1
        player.seekTo(0, 0L)
        player.play()
        return
      }
    }
    if (current.autoPlayNextSurah && current.surahNumber < 114) {
      val nextSurah = current.surahNumber + 1
      scope.launch {
        val loaded = quranRepository.ensureSurahLoaded(nextSurah).getOrNull()
        if (!loaded.isNullOrEmpty()) {
          playSurahFromAyah(nextSurah, loaded, 1, current.reciterId)
        } else {
          _state.update { it.copy(isPlaying = false, currentAyahInSurah = 0) }
        }
      }
      return
    }
    _state.update { it.copy(isPlaying = false, currentAyahInSurah = 0) }
  }

  fun playSurahFromAyah(
    surahNumber: Int,
    ayahList: List<AyahItem>,
    startAyahInSurah: Int = 1,
    reciterId: String,
  ) {
    playSurahFromAyahInternal(
      surahNumber = surahNumber,
      ayahList = ayahList,
      startAyahInSurah = startAyahInSurah,
      reciterId = reciterId,
      initialRepeatIteration = 1,
      initialOffsetInAyahMs = 0L,
      initialFullSurahPositionMs = -1L,
      autoPlay = true,
    )
  }

  private fun captureResumeAnchor(): PlaybackResumeAnchor {
    val cur = _state.value
    val hasPreparedMedia = player.mediaItemCount > 0 && player.playbackState != Player.STATE_IDLE
    val livePosMs = if (hasPreparedMedia) player.currentPosition.coerceAtLeast(0L) else cur.positionMs.coerceAtLeast(0L)
    val wasActivePlaying = player.isPlaying || cur.isPlaying || cur.isBuffering || (pendingFullSurahSeekAyah > 0 && pendingAutoPlayAfterSeek)

    return if (!cur.isFullSurahMode) {
      val entry = if (hasPreparedMedia) expandedPlaylistEntries.getOrNull(player.currentMediaItemIndex) else null
      val ayahNum = entry?.first?.ayahNumberInSurah
        ?: pendingFullSurahSeekAyah.takeIf { it > 0 }
        ?: cur.currentAyahInSurah.takeIf { it > 0 }
        ?: currentAyahList.firstOrNull()?.ayahNumberInSurah
        ?: 1
      val iter = entry?.second ?: cur.currentAyahRepeatIteration.coerceAtLeast(1)
      val offsetMs = if (livePosMs > 0L) livePosMs else pendingInAyahSeekMs.coerceAtLeast(0L)
      PlaybackResumeAnchor(
        surahNumber = cur.surahNumber,
        ayahList = currentAyahList,
        ayahNumberInSurah = ayahNum,
        repeatIteration = iter,
        inAyahOffsetMs = offsetMs,
        surahPositionMs = -1L,
        reciterId = cur.reciterId,
        autoPlay = wasActivePlaying,
      )
    } else {
      val surahPos = when {
        pendingFullSurahSeekMs >= 0L && (!hasPreparedMedia || livePosMs == 0L) -> pendingFullSurahSeekMs
        livePosMs > 0L -> livePosMs
        else -> cur.positionMs.coerceAtLeast(0L)
      }
      val matchedSeg = activeSurahTimings.lastOrNull { surahPos >= it.startMs }
      val ayahNum = pendingFullSurahSeekAyah.takeIf { it > 0 }
        ?: matchedSeg?.ayahNumber
        ?: cur.currentAyahInSurah.takeIf { it > 0 }
        ?: currentAyahList.firstOrNull()?.ayahNumberInSurah
        ?: 1
      val inAyahOff = when {
        matchedSeg != null && pendingFullSurahSeekAyah == 0 -> (surahPos - matchedSeg.startMs).coerceAtLeast(0L)
        pendingInAyahSeekMs > 0L -> pendingInAyahSeekMs
        else -> 0L
      }
      PlaybackResumeAnchor(
        surahNumber = cur.surahNumber,
        ayahList = currentAyahList,
        ayahNumberInSurah = ayahNum,
        repeatIteration = 1,
        inAyahOffsetMs = inAyahOff,
        surahPositionMs = surahPos,
        reciterId = cur.reciterId,
        autoPlay = wasActivePlaying,
      )
    }
  }

  private fun playSurahFromAyahInternal(
    surahNumber: Int,
    ayahList: List<AyahItem>,
    startAyahInSurah: Int = 1,
    reciterId: String,
    initialRepeatIteration: Int = 1,
    initialOffsetInAyahMs: Long = 0L,
    initialFullSurahPositionMs: Long = -1L,
    autoPlay: Boolean = true,
  ) {
    if (ayahList.isEmpty()) return
    val sessionId = ++activePlaybackSessionId
    fullSurahLoadJob?.cancel()
    stopProgressPolling()
    expandedPlaylistEntries = emptyList()
    player.stop()
    player.clearMediaItems()
    currentAyahList = ayahList
    usingFallbackSource = false
    activeSurahTimings = emptyList()
    activeTimingsAreExact = false

    val safeStartAyah = startAyahInSurah.coerceIn(
      ayahList.first().ayahNumberInSurah,
      ayahList.last().ayahNumberInSurah,
    )
    val safeOffsetMs = initialOffsetInAyahMs.coerceAtLeast(0L)
    val safeFullSurahMs = initialFullSurahPositionMs
    pendingFullSurahSeekAyah = safeStartAyah
    pendingInAyahSeekMs = safeOffsetMs
    pendingFullSurahSeekMs = safeFullSurahMs
    pendingAutoPlayAfterSeek = autoPlay
    lastExactRepeatAyah = safeStartAyah
    exactRepeatIteration = initialRepeatIteration.coerceAtLeast(1)

    val surahName = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)?.nameAr ?: "سورة $surahNumber"
    val requestedReciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    val requestedReciterName = requestedReciter?.nameAr ?: reciterId
    val repeatCount = _state.value.ayahRepeatCount.coerceIn(1, 7)

    if (autoPlay) {
      onBeforeStartPlayback?.invoke()
    }
    player.setPlaybackSpeed(_state.value.playbackSpeed.coerceIn(0.75f, 1.5f))

    _state.update {
      it.copy(
        surahNumber = surahNumber,
        surahNameAr = surahName,
        currentAyahInSurah = safeStartAyah,
        currentAyahRepeatIteration = exactRepeatIteration,
        reciterId = reciterId,
        reciterNameAr = requestedReciterName,
        isPlaying = false,
        isBuffering = autoPlay,
        isMiniPlayerVisible = true,
        positionMs = if (safeFullSurahMs >= 0L) safeFullSurahMs else safeOffsetMs,
        errorMessage = null,
      )
    }

    fullSurahLoadJob = scope.launch {
      val resolution = quranRepository.resolvePlaybackForSurah(
        requestedReciterId = reciterId,
        offlinePreferredReciterId = offlinePreferredReciterId,
        surahNumber = surahNumber,
        ayahs = ayahList,
        preferredKbps = preferredQualityKbps,
      )
      if (sessionId != activePlaybackSessionId) return@launch

      if (resolution.errorMessage != null) {
        _state.update {
          it.copy(
            isPlaying = false,
            isBuffering = false,
            isOfflinePlayback = false,
            errorMessage = resolution.errorMessage,
          )
        }
        stopProgressPolling()
        return@launch
      }

      val activeReciterId = resolution.reciterId
      val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == activeReciterId }
      val reciterName = reciter?.nameAr ?: activeReciterId

      if (autoPlay) {
        MediaPlaybackService.startForQuran(
          context = context,
          surahTitle = "سورة $surahName",
          reciterName = reciterName,
        )
      }

      if (resolution.isFullSurahLocal && resolution.localFullSurahFile != null) {
        val localUri = resolution.localFullSurahFile.toURI().toString()
        startFullSurahSyncedPlayback(
          sessionId = sessionId,
          surahNumber = surahNumber,
          surahName = surahName,
          ayahList = ayahList,
          startAyahInSurah = safeStartAyah,
          reciterId = activeReciterId,
          reciterName = reciterName,
          preResolvedUrl = localUri,
          isOfflineLocal = true,
          initialOffsetInAyahMs = safeOffsetMs,
          initialFullSurahPositionMs = safeFullSurahMs,
          autoPlay = autoPlay,
        )
        return@launch
      }

      if (!resolution.isLocalPlayback && quranRepository.shouldPreferFullSurahForQuality(activeReciterId, preferredQualityKbps)) {
        startFullSurahSyncedPlayback(
          sessionId = sessionId,
          surahNumber = surahNumber,
          surahName = surahName,
          ayahList = ayahList,
          startAyahInSurah = safeStartAyah,
          reciterId = activeReciterId,
          reciterName = reciterName,
          preResolvedUrl = null,
          isOfflineLocal = false,
          initialOffsetInAyahMs = safeOffsetMs,
          initialFullSurahPositionMs = safeFullSurahMs,
          autoPlay = autoPlay,
        )
        return@launch
      }

      val entries = ayahList.flatMap { ayah ->
        (1..repeatCount).map { iter -> ayah to iter }
      }
      expandedPlaylistEntries = entries

      val mediaItems = entries.map { (ayah, _) ->
        val uriStr = quranRepository.getAyahAudioUrlOrPath(
          reciterId = activeReciterId,
          surahNumber = surahNumber,
          ayahNumberInSurah = ayah.ayahNumberInSurah,
          globalAyahNumber = ayah.globalNumber,
          preferredKbps = preferredQualityKbps,
        )
        buildMediaItem(uriStr, surahNumber, surahName, ayah.ayahNumberInSurah, reciterName)
      }

      val targetIter = initialRepeatIteration.coerceIn(1, repeatCount)
      val startIndex = entries.indexOfFirst {
        it.first.ayahNumberInSurah == safeStartAyah && it.second == targetIter
      }.takeIf { it >= 0 }
        ?: entries.indexOfFirst { it.first.ayahNumberInSurah == safeStartAyah }.coerceAtLeast(0)

      pendingFullSurahSeekAyah = 0
      pendingFullSurahSeekMs = -1L
      player.repeatMode = Player.REPEAT_MODE_OFF
      player.setMediaItems(mediaItems, startIndex, safeOffsetMs)
      player.playWhenReady = autoPlay
      player.prepare()
      if (autoPlay) {
        player.play()
      }

      _state.update {
        it.copy(
          surahNumber = surahNumber,
          surahNameAr = surahName,
          currentAyahInSurah = entries[startIndex].first.ayahNumberInSurah,
          isFullSurahMode = false,
          isOfflinePlayback = resolution.isLocalPlayback,
          reciterId = activeReciterId,
          reciterNameAr = reciterName,
          isBuffering = autoPlay && !resolution.isLocalPlayback,
          isMiniPlayerVisible = true,
          currentAyahRepeatIteration = entries[startIndex].second,
          positionMs = safeOffsetMs,
          durationMs = 0L,
          errorMessage = null,
        )
      }
      if (autoPlay) {
        startProgressPolling()
      }
    }
  }

  private fun startFullSurahSyncedPlayback(
    sessionId: Long,
    surahNumber: Int,
    surahName: String,
    ayahList: List<AyahItem>,
    startAyahInSurah: Int,
    reciterId: String,
    reciterName: String,
    preResolvedUrl: String? = null,
    isOfflineLocal: Boolean = false,
    initialOffsetInAyahMs: Long = 0L,
    initialFullSurahPositionMs: Long = -1L,
    autoPlay: Boolean = true,
  ) {
    expandedPlaylistEntries = emptyList()
    val initialAyah = startAyahInSurah.coerceIn(
      ayahList.first().ayahNumberInSurah,
      ayahList.last().ayahNumberInSurah,
    )
    _state.update {
      it.copy(
        surahNumber = surahNumber,
        surahNameAr = surahName,
        currentAyahInSurah = initialAyah,
        isFullSurahMode = true,
        isOfflinePlayback = isOfflineLocal,
        reciterId = reciterId,
        reciterNameAr = reciterName,
        isBuffering = autoPlay && !isOfflineLocal,
        isMiniPlayerVisible = true,
        currentAyahRepeatIteration = 1,
        positionMs = if (initialFullSurahPositionMs >= 0L) initialFullSurahPositionMs else 0L,
        durationMs = 0L,
        errorMessage = null,
      )
    }
    if (autoPlay) {
      startProgressPolling()
    }

    fullSurahLoadJob = scope.launch {
      coroutineScope {
        val urlDeferred = async {
          preResolvedUrl ?: quranRepository.resolveFullSurahAudioUrl(reciterId, surahNumber)
        }
        val timingsDeferred = async {
          if (quranRepository.isDeviceOnline()) {
            quranRepository.getFullSurahAyahTimings(reciterId, surahNumber, ayahList)
          } else {
            emptyList()
          }
        }

        val surahUrl = urlDeferred.await()
        if (sessionId != activePlaybackSessionId) return@coroutineScope
        if (surahUrl.isNullOrBlank()) {
          _state.update {
            it.copy(
              isPlaying = false,
              isBuffering = false,
              errorMessage = "تعذر العثور على رابط التلاوة لهذا القارئ.",
            )
          }
          stopProgressPolling()
          return@coroutineScope
        }

        val item = buildMediaItem(surahUrl, surahNumber, surahName, initialAyah, reciterName)

        if (initialFullSurahPositionMs >= 0L) {
          pendingFullSurahSeekAyah = 0
          pendingInAyahSeekMs = 0L
          pendingFullSurahSeekMs = initialFullSurahPositionMs
          player.repeatMode = if (_state.value.repeatSurahEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
          player.setMediaItem(item, initialFullSurahPositionMs)
          player.playWhenReady = autoPlay
          player.prepare()
          if (autoPlay) player.play()

          val exactTimings = timingsDeferred.await()
          if (sessionId != activePlaybackSessionId) return@coroutineScope
          if (exactTimings.isNotEmpty()) {
            activeSurahTimings = exactTimings
            activeTimingsAreExact = true
          }
          return@coroutineScope
        }

        val needNonZeroSeek = initialAyah > ayahList.first().ayahNumberInSurah || initialOffsetInAyahMs > 0L
        if (!needNonZeroSeek) {
          pendingFullSurahSeekAyah = 0
          pendingInAyahSeekMs = 0L
          pendingFullSurahSeekMs = -1L
          player.repeatMode = if (_state.value.repeatSurahEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
          player.setMediaItem(item, 0L)
          player.playWhenReady = autoPlay
          player.prepare()
          if (autoPlay) player.play()

          val exactTimings = timingsDeferred.await()
          if (sessionId != activePlaybackSessionId) return@coroutineScope
          if (exactTimings.isNotEmpty()) {
            activeSurahTimings = exactTimings
            activeTimingsAreExact = true
          }
          return@coroutineScope
        }

        // Resolving exact Ayah/millisecond timestamp BEFORE starting audio so 0:00 never plays
        val exactTimings = timingsDeferred.await()
        if (sessionId != activePlaybackSessionId) return@coroutineScope

        if (exactTimings.isNotEmpty()) {
          activeSurahTimings = exactTimings
          activeTimingsAreExact = true
          val targetSeg = exactTimings.firstOrNull { it.ayahNumber == initialAyah }
          val seekMs = if (targetSeg != null) {
            val maxOff = (targetSeg.endMs - targetSeg.startMs - 250L).coerceAtLeast(0L)
            targetSeg.startMs + initialOffsetInAyahMs.coerceIn(0L, maxOff)
          } else {
            0L
          }
          pendingFullSurahSeekAyah = 0
          pendingInAyahSeekMs = 0L
          pendingFullSurahSeekMs = seekMs
          lastExactRepeatAyah = initialAyah
          exactRepeatIteration = 1
          player.repeatMode = if (_state.value.repeatSurahEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
          player.setMediaItem(item, seekMs)
          player.playWhenReady = autoPlay
          player.prepare()
          if (autoPlay) player.play()
          _state.update { it.copy(positionMs = seekMs, currentAyahInSurah = initialAyah) }
        } else {
          // Exact timings unavailable: prepare paused, wait for duration in syncPlaybackState(), seek, then play
          pendingFullSurahSeekAyah = initialAyah
          pendingInAyahSeekMs = initialOffsetInAyahMs
          pendingAutoPlayAfterSeek = autoPlay
          player.repeatMode = if (_state.value.repeatSurahEnabled) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
          player.setMediaItem(item)
          player.playWhenReady = false
          player.prepare()
        }
      }
    }
  }

  private fun tryPlayWithFallback(
    surahNumber: Int,
    ayahList: List<AyahItem>,
    startAyahInSurah: Int,
    reciterId: String,
    initialOffsetInAyahMs: Long = 0L,
    autoPlay: Boolean = true,
  ): Boolean {
    val firstAyah = ayahList.firstOrNull { it.ayahNumberInSurah == startAyahInSurah } ?: ayahList.first()
    val reciter = QuranMetaSeedData.reciters.firstOrNull { it.id == reciterId }
    val surahName = QuranMetaSeedData.surahs.getOrNull(surahNumber - 1)?.nameAr ?: "سورة $surahNumber"
    val reciterName = reciter?.nameAr ?: reciterId
    val wasFullSurahMode = _state.value.isFullSurahMode
    val testUrl = quranRepository.getFallbackAyahAudioUrl(reciterId, surahNumber, firstAyah.ayahNumberInSurah, firstAyah.globalNumber)

    usingFallbackSource = true

    if (!wasFullSurahMode && reciter?.islamicNetworkId == null && reciter?.mp3QuranSlug != null) {
      val sessionId = ++activePlaybackSessionId
      pendingFullSurahSeekAyah = startAyahInSurah
      pendingInAyahSeekMs = initialOffsetInAyahMs.coerceAtLeast(0L)
      pendingAutoPlayAfterSeek = autoPlay
      startFullSurahSyncedPlayback(
        sessionId = sessionId,
        surahNumber = surahNumber,
        surahName = surahName,
        ayahList = ayahList,
        startAyahInSurah = startAyahInSurah,
        reciterId = reciterId,
        reciterName = reciterName,
        initialOffsetInAyahMs = initialOffsetInAyahMs.coerceAtLeast(0L),
        autoPlay = autoPlay,
      )
      return true
    }

    val canFallbackPerAyah = reciter?.islamicNetworkId != null || (wasFullSurahMode && reciter?.everyAyahFolder != null)
    if (!canFallbackPerAyah || testUrl == null) return false

    val repeatCount = _state.value.ayahRepeatCount.coerceIn(1, 7)
    val entries = ayahList.flatMap { ayah -> (1..repeatCount).map { iter -> ayah to iter } }
    expandedPlaylistEntries = entries

    val mediaItems = entries.map { (ayah, _) ->
      val uriStr = quranRepository.getFallbackAyahAudioUrl(reciterId, surahNumber, ayah.ayahNumberInSurah, ayah.globalNumber)
        ?: testUrl
      buildMediaItem(uriStr, surahNumber, surahName, ayah.ayahNumberInSurah, reciterName)
    }

    val startIndex = entries.indexOfFirst { it.first.ayahNumberInSurah == startAyahInSurah }.coerceAtLeast(0)
    pendingFullSurahSeekAyah = 0
    _state.update { it.copy(isFullSurahMode = false) }
    player.repeatMode = Player.REPEAT_MODE_OFF
    player.setMediaItems(mediaItems, startIndex, initialOffsetInAyahMs.coerceAtLeast(0L))
    player.playWhenReady = autoPlay
    player.prepare()
    if (autoPlay) {
      player.play()
      startProgressPolling()
    }
    return true
  }

  private fun buildMediaItem(
    uriStr: String,
    surahNumber: Int,
    surahName: String,
    ayahNumberInSurah: Int,
    reciterName: String,
  ): MediaItem {
    val label = if (ayahNumberInSurah > 0) "$surahName — آية $ayahNumberInSurah" else "سورة $surahName"
    return MediaItem.Builder()
      .setUri(Uri.parse(uriStr))
      .setMediaId("$surahNumber:$ayahNumberInSurah")
      .setMediaMetadata(
        MediaMetadata.Builder()
          .setTitle(label)
          .setArtist(reciterName)
          .build()
      )
      .build()
  }

  fun syncOptions(
    repeatSurah: Boolean,
    autoNextSurah: Boolean,
    ayahRepeatCount: Int,
    playbackSpeed: Float,
    offlinePreferredReciterId: String = this.offlinePreferredReciterId,
    downloadQualityKbps: Int = this.preferredQualityKbps,
  ) {
    val oldQuality = this.preferredQualityKbps
    val oldRepeat = _state.value.ayahRepeatCount
    val clampedSpeed = playbackSpeed.coerceIn(0.75f, 1.5f)
    val clampedRepeat = ayahRepeatCount.coerceIn(1, 7)

    val hasActiveSession = currentAyahList.isNotEmpty() &&
      (_state.value.isPlaying || _state.value.isBuffering || _state.value.isMiniPlayerVisible || player.mediaItemCount > 0)
    val qualityChangedWhileActiveOnline = oldQuality != downloadQualityKbps &&
      hasActiveSession &&
      !_state.value.isOfflinePlayback
    val repeatChangedWhileActive = oldRepeat != clampedRepeat &&
      hasActiveSession &&
      !_state.value.isFullSurahMode

    // Capture exact live position and pause old stream BEFORE updating state/options
    val resumeAnchor = if (qualityChangedWhileActiveOnline || repeatChangedWhileActive) {
      captureResumeAnchor().also {
        player.pause()
        stopProgressPolling()
      }
    } else {
      null
    }

    this.offlinePreferredReciterId = offlinePreferredReciterId
    this.preferredQualityKbps = downloadQualityKbps
    _state.update {
      it.copy(
        repeatSurahEnabled = repeatSurah,
        autoPlayNextSurah = autoNextSurah,
        ayahRepeatCount = clampedRepeat,
        playbackSpeed = clampedSpeed,
        qualityKbps = downloadQualityKbps,
      )
    }
    player.setPlaybackSpeed(clampedSpeed)
    if (_state.value.isFullSurahMode) {
      player.repeatMode = if (repeatSurah) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    if (resumeAnchor != null) {
      playSurahFromAyahInternal(
        surahNumber = resumeAnchor.surahNumber,
        ayahList = resumeAnchor.ayahList,
        startAyahInSurah = resumeAnchor.ayahNumberInSurah,
        reciterId = resumeAnchor.reciterId,
        initialRepeatIteration = resumeAnchor.repeatIteration.coerceIn(1, clampedRepeat),
        initialOffsetInAyahMs = resumeAnchor.inAyahOffsetMs,
        initialFullSurahPositionMs = resumeAnchor.surahPositionMs,
        autoPlay = resumeAnchor.autoPlay,
      )
    }
  }

  fun togglePlayPause() {
    if (player.isPlaying) {
      player.pause()
    } else if (player.mediaItemCount > 0) {
      onBeforeStartPlayback?.invoke()
      MediaPlaybackService.startForQuran(
        context = context,
        surahTitle = "سورة ${_state.value.surahNameAr}",
        reciterName = _state.value.reciterNameAr,
      )
      player.play()
      startProgressPolling()
    } else if (currentAyahList.isNotEmpty()) {
      playSurahFromAyah(
        _state.value.surahNumber,
        currentAyahList,
        _state.value.currentAyahInSurah.takeIf { it > 0 } ?: 1,
        _state.value.reciterId,
      )
    }
  }

  fun seekTo(positionMs: Long) {
    if (player.mediaItemCount > 0) {
      pendingFullSurahSeekAyah = 0
      player.seekTo(positionMs.coerceAtLeast(0L))
      syncPlaybackState()
    }
  }

  fun seekToNextAyah() {
    val cur = _state.value
    if (cur.isFullSurahMode && activeSurahTimings.isNotEmpty()) {
      val curIdx = activeSurahTimings.indexOfFirst { it.ayahNumber == cur.currentAyahInSurah }
      val nextIdx = if (curIdx >= 0) curIdx + 1 else 1
      if (nextIdx in activeSurahTimings.indices) {
        val nextSeg = activeSurahTimings[nextIdx]
        pendingFullSurahSeekAyah = 0
        lastExactRepeatAyah = nextSeg.ayahNumber
        exactRepeatIteration = 1
        player.seekTo(nextSeg.startMs)
        _state.update {
          it.copy(
            currentAyahInSurah = nextSeg.ayahNumber,
            currentAyahRepeatIteration = 1,
            positionMs = nextSeg.startMs,
          )
        }
      } else if (cur.autoPlayNextSurah && cur.surahNumber < 114) {
        playNextSurah()
      }
      return
    }
    if (player.hasNextMediaItem()) {
      player.seekToNextMediaItem()
    } else if (cur.autoPlayNextSurah && cur.surahNumber < 114) {
      playNextSurah()
    }
  }

  fun seekToPreviousAyah() {
    val cur = _state.value
    if (cur.isFullSurahMode && activeSurahTimings.isNotEmpty()) {
      val curIdx = activeSurahTimings.indexOfFirst { it.ayahNumber == cur.currentAyahInSurah }
        .coerceAtLeast(0)
      val curSeg = activeSurahTimings[curIdx]
      if ((player.currentPosition - curSeg.startMs) > 2500L) {
        pendingFullSurahSeekAyah = 0
        player.seekTo(curSeg.startMs)
        _state.update { it.copy(positionMs = curSeg.startMs) }
      } else if (curIdx > 0) {
        val prevSeg = activeSurahTimings[curIdx - 1]
        pendingFullSurahSeekAyah = 0
        lastExactRepeatAyah = prevSeg.ayahNumber
        exactRepeatIteration = 1
        player.seekTo(prevSeg.startMs)
        _state.update {
          it.copy(
            currentAyahInSurah = prevSeg.ayahNumber,
            currentAyahRepeatIteration = 1,
            positionMs = prevSeg.startMs,
          )
        }
      } else if (cur.surahNumber > 1) {
        playPreviousSurah()
      }
      return
    }
    if (player.hasPreviousMediaItem()) {
      player.seekToPreviousMediaItem()
    } else if (cur.surahNumber > 1) {
      playPreviousSurah()
    }
  }

  fun playNextSurah() {
    val cur = _state.value
    val nextSurah = (cur.surahNumber + 1).coerceAtMost(114)
    if (nextSurah == cur.surahNumber) return
    scope.launch {
      val loaded = quranRepository.ensureSurahLoaded(nextSurah).getOrNull()
      if (!loaded.isNullOrEmpty()) {
        playSurahFromAyah(nextSurah, loaded, 1, cur.reciterId)
      }
    }
  }

  fun playPreviousSurah() {
    val cur = _state.value
    val prevSurah = (cur.surahNumber - 1).coerceAtLeast(1)
    if (prevSurah == cur.surahNumber) return
    scope.launch {
      val loaded = quranRepository.ensureSurahLoaded(prevSurah).getOrNull()
      if (!loaded.isNullOrEmpty()) {
        playSurahFromAyah(prevSurah, loaded, 1, cur.reciterId)
      }
    }
  }

  fun stop() {
    activePlaybackSessionId++
    fullSurahLoadJob?.cancel()
    stopProgressPolling()
    player.stop()
    _state.update {
      it.copy(
        isPlaying = false,
        isBuffering = false,
        currentAyahInSurah = 0,
        positionMs = 0L,
      )
    }
  }

  internal fun dismissInternalFromService() {
    activePlaybackSessionId++
    fullSurahLoadJob?.cancel()
    stopProgressPolling()
    player.stop()
    player.clearMediaItems()
    _state.update {
      it.copy(
        isPlaying = false,
        isBuffering = false,
        isOfflinePlayback = false,
        currentAyahInSurah = 0,
        positionMs = 0L,
        durationMs = 0L,
        isMiniPlayerVisible = false,
      )
    }
  }

  fun dismissMiniPlayer() {
    dismissInternalFromService()
    MediaPlaybackService.stopAll(context)
  }

  fun clearError() {
    _state.update { it.copy(errorMessage = null) }
  }

  private fun startProgressPolling() {
    if (progressJob?.isActive == true) return
    progressJob = scope.launch {
      while (true) {
        syncPlaybackState()
        delay(100L)
      }
    }
  }

  private fun stopProgressPolling() {
    progressJob?.cancel()
    progressJob = null
  }

  fun release() {
    fullSurahLoadJob?.cancel()
    stopProgressPolling()
    player.release()
  }
}
